import React from 'react';
import { Link } from 'react-router-dom';
import { FiArrowUpRight, FiMapPin } from 'react-icons/fi';

const palettes = [
  ['#f9cfac', '#cb7554', '#873e35', '#fce3b9'],
  ['#bddedc', '#548f8a', '#194c51', '#ffe0a4'],
  ['#e3d6e7', '#937493', '#483d62', '#ffce9b'],
];

function Postcard({ id }) {
  const variant = Number(id) % palettes.length || 0;
  const [sky, hill, ink, wall] = palettes[variant];
  return (
    <svg viewBox="0 0 360 166" aria-hidden="true" style={{ background: sky }}>
      <circle cx={variant === 1 ? 280 : 72} cy="58" r="36" fill="#fff2ce"/>
      <path fill={hill} d="M0 114L86 73L143 108L288 36L360 74V166H0Z"/>
      {[0,1,2].map(i => {
        const y = 40 + ((i + variant) % 3) * 21;
        return (
          <g key={i} transform={`translate(${93 + i*58} ${y})`}>
            <rect width="58" height="130" fill={wall}/>
            <path d="M-5 0L29 -20L63 0Z" fill={ink}/>
            {[10,34].map(x => <path key={x} fill={ink}
              d={`M${x} 36V20a7 7 0 0 1 14 0v16z m0 40V60a7 7 0 0 1 14 0v16z`}/>)}
          </g>
        );
      })}
      <path fill={ink} d="M0 97Q60 107 131 146Q281 167 360 93V166H0Z"/>
      {[53,76,276,306].map((x,i) => <ellipse key={x} cx={x} cy="112" rx="12" ry={i%2 ? 40 : 57} fill={ink}/>)}
    </svg>
  );
}

export default function HotelCard({ hotel }) {
  return (
    <article className="stay-card">
      <Postcard id={hotel.id}/>
      <div>
        <small><FiMapPin aria-hidden="true"/> {hotel.city}
          {hotel.starRating != null && <strong>★ {hotel.starRating}</strong>}
        </small>
        <h3><Link to={'/hotels/' + hotel.id}>{hotel.name}</Link><FiArrowUpRight aria-hidden="true"/></h3>
        <p>{hotel.description}</p>
      </div>
    </article>
  );
}
